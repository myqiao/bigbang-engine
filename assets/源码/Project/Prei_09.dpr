program Prei_09;

uses
  Forms,
  Rei_09 in 'REI_09.PAS' {Rei40_09};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_09, Rei40_09);
  Application.Run;
end.
