program Prei_16;

uses
  Forms,
  Rei_16 in 'REI_16.PAS' {Rei40_16};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_16, Rei40_16);
  Application.Run;
end.
