program Prei_11;

uses
  Forms,
  Rei_11 in 'REI_11.PAS' {Rei40_11};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_11, Rei40_11);
  Application.Run;
end.
